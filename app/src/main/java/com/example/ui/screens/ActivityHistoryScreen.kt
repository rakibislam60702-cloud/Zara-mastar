package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminConstants
import com.example.data.ReadOnlyNodeEntry
import com.example.data.UiState
import com.example.ui.components.KeyValueRow
import com.example.ui.components.ReadOnlyModeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.ZaraEmptyState
import com.example.ui.components.ZaraErrorBanner
import com.example.ui.components.ZaraLoadingState
import com.example.ui.components.ZaraPermissionDeniedBanner
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.RoyalVioletBright
import com.example.ui.theme.RoyalVioletContainer

@Composable
fun ActivityHistoryScreen(
    pendingPaymentsState: UiState<List<ReadOnlyNodeEntry>>,
    adminEmail: String,
    adminUid: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Authorized Read-Only Session Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Authorized Read-Only Session",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    KeyValueRow("Email", adminEmail.ifBlank { AdminConstants.NOT_AVAILABLE })
                    KeyValueRow("UID", adminUid.ifBlank { AdminConstants.NOT_AVAILABLE }, monoValue = true, valueColor = ElectricBlueBright)
                    KeyValueRow("Project ID", AdminConstants.FIREBASE_PROJECT_ID, monoValue = true)
                    KeyValueRow("RTDB URL", AdminConstants.RTDB_URL, monoValue = true)
                    KeyValueRow("App ID", AdminConstants.FIREBASE_APP_ID, monoValue = true)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Logout,
                            contentDescription = null,
                            tint = AlertRedBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out", color = AlertRedBright)
                    }
                }
            }
        }

        item {
            ReadOnlyModeBanner(
                detail = "Displays raw entries from /pending_payments only. Approve, Reject, and delete actions are disabled."
            )
        }

        item {
            SectionHeader(
                title = "Pending Payments",
                subtitle = "Read-only view of /${AdminConstants.PATH_PENDING_PAYMENTS}"
            )
        }

        when (pendingPaymentsState) {
            is UiState.Loading -> item { ZaraLoadingState("Reading /pending_payments…") }
            is UiState.PermissionDenied -> item { ZaraPermissionDeniedBanner(pendingPaymentsState.message) }
            is UiState.Error -> item { ZaraErrorBanner(pendingPaymentsState.message) }
            is UiState.Empty -> item {
                ZaraEmptyState(
                    title = "/pending_payments Is Empty",
                    description = "No child entries were returned under /${AdminConstants.PATH_PENDING_PAYMENTS}.",
                    icon = Icons.Rounded.Payments
                )
            }
            is UiState.Success -> {
                items(pendingPaymentsState.data, key = { it.key }) { entry ->
                    PendingPaymentRawCard(entry)
                }
            }
        }
    }
}

@Composable
private fun PendingPaymentRawCard(entry: ReadOnlyNodeEntry) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_payment_card_${entry.key}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RoyalVioletContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = RoyalVioletBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = entry.key,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    label = "READ-ONLY",
                    accentColor = AmberWarning,
                    containerColor = AmberContainer,
                    leadingDot = false
                )
            }

            if (entry.fields.isEmpty()) {
                Text(
                    text = AdminConstants.NOT_AVAILABLE,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkTertiary
                )
            } else {
                HorizontalDivider(color = NavyBorder.copy(alpha = 0.6f))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    entry.fields.entries.forEachIndexed { index, (k, v) ->
                        KeyValueRow(label = k, value = v, monoValue = true)
                        if (index < entry.fields.size - 1) {
                            HorizontalDivider(color = NavyBorder.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
    }
}

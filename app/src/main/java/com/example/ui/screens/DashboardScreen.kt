package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AdminConstants
import com.example.data.ReadOnlyAdminConfig
import com.example.data.ReadOnlyDashboardSummary
import com.example.data.ReadOnlyNodeEntry
import com.example.data.UiState
import com.example.ui.components.KeyValueRow
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.ReadOnlyModeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.ZaraEmptyState
import com.example.ui.components.ZaraErrorBanner
import com.example.ui.components.ZaraLoadingState
import com.example.ui.components.ZaraPermissionDeniedBanner
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBorder
import com.example.ui.theme.AlertRedBright
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.RoyalVioletBright
import com.example.ui.theme.VipGold

@Composable
fun DashboardScreen(
    adminConfigState: UiState<ReadOnlyAdminConfig>,
    devicesState: UiState<List<ReadOnlyNodeEntry>>,
    pendingPaymentsState: UiState<List<ReadOnlyNodeEntry>>,
    summary: ReadOnlyDashboardSummary,
    onViewConfigTab: () -> Unit,
    onViewPaymentsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unverifiedMetricValue = when (devicesState) {
        is UiState.PermissionDenied -> AdminConstants.PERMISSION_DENIED
        is UiState.Error -> AdminConstants.NOT_LOADED
        else -> AdminConstants.NOT_AVAILABLE
    }

    val unverifiedSubtitle = when (devicesState) {
        is UiState.PermissionDenied -> "Blocked by RTDB Rules"
        is UiState.Error -> "Read error on /devices"
        else -> "Schema unverified"
    }

    val connectionStatusText = when {
        adminConfigState is UiState.PermissionDenied ||
            devicesState is UiState.PermissionDenied ||
            pendingPaymentsState is UiState.PermissionDenied -> "Access Restricted"
        adminConfigState is UiState.Error ||
            devicesState is UiState.Error ||
            pendingPaymentsState is UiState.Error -> "Read Error"
        adminConfigState is UiState.Loading ||
            devicesState is UiState.Loading ||
            pendingPaymentsState is UiState.Loading -> "Reading RTDB…"
        else -> "Read-Only Active"
    }

    val connectionStatusColor = when (connectionStatusText) {
        "Access Restricted", "Read Error" -> AlertRedBright
        "Reading RTDB…" -> AmberWarning
        else -> EmeraldSuccess
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Highly visible RED SECURITY ALERT — GLOBAL EMERGENCY CONTROL (Disabled in Read-Only Mode)
        item {
            SecurityRedAlertPanel(
                adminConfigState = adminConfigState,
                onViewConfig = onViewConfigTab
            )
        }

        // 2. Read-Only Safety Banner
        item {
            ReadOnlyModeBanner(
                detail = "Connected strictly in Read-Only Mode to /admin_config, /devices, and /pending_payments. No writes, updates, deletes, or new paths are executed."
            )
        }

        // 3. Brand Hero Card
        item {
            BrandCommandBanner(
                statusText = connectionStatusText,
                statusColor = connectionStatusColor
            )
        }

        // 4. Verified Root-Path Counts
        item {
            SectionHeader(
                title = "Verified RTDB Paths",
                subtitle = "Live read-only counts from ${AdminConstants.FIREBASE_PROJECT_ID}"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiMetricCard(
                    label = "/devices Keys",
                    value = summary.totalDevicesText,
                    subtitle = summary.devicesCaption,
                    icon = Icons.Rounded.Devices,
                    accentColor = ElectricBlueBright,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "/pending_payments",
                    value = summary.pendingPaymentsText,
                    subtitle = summary.pendingCaption,
                    icon = Icons.Rounded.Payments,
                    accentColor = RoyalVioletBright,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            KpiMetricCard(
                label = "/admin_config Fields",
                value = summary.adminConfigKeysText,
                subtitle = summary.adminConfigCaption,
                icon = Icons.Rounded.Settings,
                accentColor = EmeraldSuccess,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 5. Explicit path status banners when restricted or failed
        if (devicesState is UiState.PermissionDenied) {
            item { ZaraPermissionDeniedBanner(devicesState.message) }
        } else if (devicesState is UiState.Error) {
            item { ZaraErrorBanner(devicesState.message) }
        }

        if (pendingPaymentsState is UiState.PermissionDenied) {
            item { ZaraPermissionDeniedBanner(pendingPaymentsState.message) }
        } else if (pendingPaymentsState is UiState.Error) {
            item { ZaraErrorBanner(pendingPaymentsState.message) }
        }

        // 6. Unverified Telemetry Metrics (honestly marked Not Available — never fabricated zeros)
        item {
            SectionHeader(
                title = "Fleet Telemetry",
                subtitle = summary.schemaPendingNote
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiMetricCard(
                    label = "VIP Devices",
                    value = unverifiedMetricValue,
                    subtitle = unverifiedSubtitle,
                    icon = Icons.Rounded.WorkspacePremium,
                    accentColor = VipGold,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "Active Now",
                    value = unverifiedMetricValue,
                    subtitle = unverifiedSubtitle,
                    icon = Icons.Rounded.Wifi,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiMetricCard(
                    label = "Blocked",
                    value = unverifiedMetricValue,
                    subtitle = unverifiedSubtitle,
                    icon = Icons.Rounded.Block,
                    accentColor = AlertRedBright,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "Today",
                    value = unverifiedMetricValue,
                    subtitle = unverifiedSubtitle,
                    icon = Icons.Rounded.CalendarToday,
                    accentColor = RoyalVioletBright,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiMetricCard(
                    label = "This Month",
                    value = unverifiedMetricValue,
                    subtitle = unverifiedSubtitle,
                    icon = Icons.Rounded.CalendarMonth,
                    accentColor = ElectricBlueBright,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "This Year",
                    value = unverifiedMetricValue,
                    subtitle = unverifiedSubtitle,
                    icon = Icons.Rounded.EventNote,
                    accentColor = RoyalVioletBright,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7. Compact Read-Only /admin_config Snapshot Preview
        item {
            SectionHeader(
                title = "/admin_config Preview",
                subtitle = "Raw existing fields returned from Realtime Database",
                trailing = {
                    TextButton(
                        onClick = onViewConfigTab,
                        modifier = Modifier.testTag("view_full_config_button")
                    ) {
                        Text("View All")
                    }
                }
            )
        }

        when (adminConfigState) {
            is UiState.Loading -> item { ZaraLoadingState("Reading /admin_config…") }
            is UiState.PermissionDenied -> item { ZaraPermissionDeniedBanner(adminConfigState.message) }
            is UiState.Error -> item { ZaraErrorBanner(adminConfigState.message) }
            is UiState.Empty -> item {
                ZaraEmptyState(
                    title = "/admin_config Is Empty",
                    description = "No fields were returned from /${AdminConstants.PATH_ADMIN_CONFIG}.",
                    icon = Icons.Rounded.Settings
                )
            }
            is UiState.Success -> {
                val entries = adminConfigState.data.rawFields.entries.toList()
                val preview = entries.take(8)
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, NavyBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            preview.forEachIndexed { index, (k, v) ->
                                KeyValueRow(label = k, value = v, monoValue = true)
                                if (index < preview.lastIndex) {
                                    HorizontalDivider(color = NavyBorder.copy(alpha = 0.5f))
                                }
                            }
                            if (entries.size > preview.size) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "+${entries.size - preview.size} more fields available in Ads / Config tab",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlueBright
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Honest Architecture Note
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = ElectricBlueBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Existing Keyboard Data Protected",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "No Cloud Firestore operations run in this build. Database Rules and existing Zara Keyboard data are never modified.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                        TextButton(
                            onClick = onViewPaymentsTab,
                            modifier = Modifier.testTag("view_payments_button")
                        ) {
                            Text("Inspect /pending_payments")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityRedAlertPanel(
    adminConfigState: UiState<ReadOnlyAdminConfig>,
    onViewConfig: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, AlertRedBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("security_red_alert_panel")
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(AlertRedContainer, Color(0xFF1F0F1A), NavySurface)
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AlertRed.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = "Security Alert",
                                tint = AlertRed,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "SECURITY RED ALERT",
                                style = MaterialTheme.typography.labelLarge,
                                color = AlertRedBright,
                                maxLines = 1
                            )
                            Text(
                                text = "Global Emergency Control",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    StatusBadge(
                        label = "READ-ONLY",
                        accentColor = AmberWarning,
                        containerColor = AmberContainer
                    )
                }

                val statusDescription = when (adminConfigState) {
                    is UiState.Loading -> "Reading /admin_config for existing values…"
                    is UiState.PermissionDenied -> "Permission Denied on /admin_config. Emergency lock status is unavailable."
                    is UiState.Error -> "Could not read /admin_config. Emergency lock status is unavailable."
                    is UiState.Empty -> "No fields found in /admin_config."
                    is UiState.Success -> "Loaded ${adminConfigState.data.rawFields.size} existing field(s) from /admin_config. Global Lock field name is not yet verified."
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyVoid.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, AlertRedBorder.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = statusDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Lock Status: ${AdminConstants.NOT_AVAILABLE} • Write Controls Disabled",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberWarning
                        )
                    }
                }

                // Both emergency write actions stay strictly disabled in Read-Only Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AlertRed,
                            contentColor = Color.White,
                            disabledContainerColor = NavySurfaceElevated,
                            disabledContentColor = InkTertiary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("global_lock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Lock (Disabled)",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSuccess,
                            contentColor = NavyVoid,
                            disabledContainerColor = NavySurfaceElevated,
                            disabledContentColor = InkTertiary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("global_unlock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Unlock (Disabled)",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }

                TextButton(
                    onClick = onViewConfig,
                    modifier = Modifier.testTag("inspect_admin_config_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Inspect raw /admin_config fields")
                }
            }
        }
    }
}

@Composable
private fun BrandCommandBanner(
    statusText: String,
    statusColor: Color
) {
    val heroPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_command_hero_1798368715429)
    } else null
    val iconPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_zara_admin_fg_1798368696755)
    } else null

    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, NavyBorder),
        color = NavySurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_command_hero_1798368715429,
                contentDescription = null,
                placeholder = heroPreview,
                error = heroPreview,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
                alpha = 0.65f
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                NavyVoid.copy(alpha = 0.92f),
                                NavySurface.copy(alpha = 0.72f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, ElectricBlueBright.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.ic_zara_admin_fg_1798368696755,
                        contentDescription = "Zara Master Admin icon",
                        placeholder = iconPreview,
                        error = iconPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AdminConstants.BRAND_TITLE,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = AdminConstants.BRAND_DEVELOPER,
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricBlueBright
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${AdminConstants.FIREBASE_PROJECT_ID} • $statusText",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

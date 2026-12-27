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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AdminConstants
import com.example.data.ReadOnlyAdminConfig
import com.example.data.UiState
import com.example.ui.components.KeyValueRow
import com.example.ui.components.ReadOnlyModeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.ZaraEmptyState
import com.example.ui.components.ZaraErrorBanner
import com.example.ui.components.ZaraLoadingState
import com.example.ui.components.ZaraPermissionDeniedBanner
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.VipGold

@Composable
fun AdManagementScreen(
    adminConfigState: UiState<ReadOnlyAdminConfig>,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Ads & /admin_config",
                subtitle = "Read-only view of existing config — all write switches disabled"
            )
        }

        item {
            ReadOnlyModeBanner(
                detail = "Ad Management switches and Save are disabled in Read-Only Mode so existing /admin_config values cannot be altered."
            )
        }

        // Honest AdMob inspection banner — NO invented Ad Unit IDs
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AmberContainer,
                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "AdMob Unit IDs Not Configured",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberWarning
                        )
                        Text(
                            text = "No AdMob SDK or Ad Unit IDs were provided in this workspace. No fake IDs or placement values are created.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Disabled switches preserving visual design
        item {
            DisabledAdToggleCard(
                title = "Global Ads Kill-Switch",
                description = "Disabled until exact /admin_config field name and write rules are verified.",
                icon = Icons.Rounded.Campaign,
                iconTint = ElectricBlueBright,
                testTag = "switch_global_ads_disable"
            )
        }

        item {
            DisabledAdToggleCard(
                title = "VIP Ad-Free Experience",
                description = "Disabled until exact VIP and ad-free field names are confirmed.",
                icon = Icons.Rounded.WorkspacePremium,
                iconTint = VipGold,
                testTag = "switch_vip_ad_free"
            )
        }

        item {
            Button(
                onClick = {},
                enabled = false,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = NavySurfaceElevated,
                    disabledContentColor = InkTertiary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_ad_settings_button")
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Ad Settings (Disabled)")
            }
        }

        item {
            SectionHeader(
                title = "Raw /admin_config Snapshot",
                subtitle = "Exact fields read from Firebase Realtime Database"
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
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, NavyBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            entries.forEachIndexed { index, (k, v) ->
                                KeyValueRow(label = k, value = v, monoValue = true)
                                if (index < entries.lastIndex) {
                                    HorizontalDivider(color = NavyBorder.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DisabledAdToggleCard(
    title: String,
    description: String,
    icon: ImageVector,
    iconTint: Color,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusBadge("DISABLED", AmberWarning, AmberContainer, leadingDot = false)
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(description, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
            Switch(
                checked = false,
                enabled = false,
                onCheckedChange = {},
                colors = SwitchDefaults.colors(
                    disabledUncheckedTrackColor = NavySurfaceElevated
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

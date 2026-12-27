package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.ReadOnlyModeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.ZaraEmptyState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.RoyalVioletContainer

private val PendingDurationLabels = listOf("7 Days", "30 Days", "90 Days", "1 Year", "Lifetime")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpecialKeyMakerScreen(
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ReadOnlyModeBanner(
                detail = "Special Key Maker is disabled. No placeholder keys are generated until Zara Keyboard's real SpecialKeyManager path and key format are verified."
            )
        }

        // Disabled Generator Card (preserves exact visual styling)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    ElectricBlueContainer.copy(alpha = 0.65f),
                                    RoyalVioletContainer.copy(alpha = 0.5f),
                                    NavySurface
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ElectricBlue.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VpnKey,
                                        contentDescription = null,
                                        tint = ElectricBlueBright.copy(alpha = 0.7f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Special Key Maker",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Awaiting verified RTDB path & key format",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                            StatusBadge(
                                label = "DISABLED",
                                accentColor = AmberWarning,
                                containerColor = AmberContainer
                            )
                        }

                        Text(
                            text = "VIP Duration (Locked)",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkSecondary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PendingDurationLabels.forEach { label ->
                                FilterChip(
                                    selected = false,
                                    enabled = false,
                                    onClick = {},
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        disabledContainerColor = NavySurfaceElevated.copy(alpha = 0.6f),
                                        disabledLabelColor = InkTertiary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = false,
                                        selected = false,
                                        disabledBorderColor = NavyBorder
                                    ),
                                    modifier = Modifier.testTag("duration_chip_${label.lowercase().replace(" ", "_")}")
                                )
                            }
                        }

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
                                .testTag("generate_single_key_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Generate Key (Disabled)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Text(
                            text = "No placeholder or dummy key format will be shown here.",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkTertiary
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Key Inventory",
                subtitle = "Exact Realtime Database path is not verified yet"
            )
        }

        item {
            ZaraEmptyState(
                title = "Special Key Path Not Verified",
                description = "Only /admin_config, /devices, and /pending_payments are read in this build. Once SpecialKeyManager source code is provided, real key inventory and generation can be enabled safely.",
                icon = Icons.Rounded.Key
            )
        }
    }
}

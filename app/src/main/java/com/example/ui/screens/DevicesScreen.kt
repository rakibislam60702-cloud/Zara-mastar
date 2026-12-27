package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
    devicesState: UiState<List<ReadOnlyNodeEntry>>,
    selectedDeviceKey: String?,
    onSelectDevice: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }

    val devices = (devicesState as? UiState.Success)?.data.orEmpty()
    val selectedDevice = selectedDeviceKey?.let { key -> devices.firstOrNull { it.key == key } }

    val filteredDevices = remember(devices, searchQuery) {
        devices.filter { it.matchingPreview(searchQuery) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Devices (/devices)",
                subtitle = "Read-only inspection of actual existing keys and fields"
            )
        }

        item {
            ReadOnlyModeBanner(
                detail = "Showing raw database keys under /devices without inventing field names. Grant VIP, Revoke VIP, and Block/Unblock remain disabled."
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search device key or raw field value") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = ElectricBlueBright
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = InkSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = NavyBorder,
                    focusedContainerColor = NavySurface,
                    unfocusedContainerColor = NavySurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("device_search_input")
            )
        }

        when (devicesState) {
            is UiState.Loading -> item { ZaraLoadingState("Reading /devices from Realtime Database…") }
            is UiState.PermissionDenied -> item { ZaraPermissionDeniedBanner(devicesState.message) }
            is UiState.Error -> item { ZaraErrorBanner(devicesState.message) }
            is UiState.Empty -> item {
                ZaraEmptyState(
                    title = "/devices Is Empty",
                    description = "No child records were returned under /${AdminConstants.PATH_DEVICES}.",
                    icon = Icons.Rounded.Devices
                )
            }
            is UiState.Success -> {
                if (filteredDevices.isEmpty()) {
                    item {
                        ZaraEmptyState(
                            title = "No Matching Devices",
                            description = "Try clearing your search query.",
                            icon = Icons.Rounded.Devices
                        )
                    }
                } else {
                    items(filteredDevices, key = { it.key }) { entry ->
                        RawDeviceCard(
                            entry = entry,
                            onClick = { onSelectDevice(entry.key) }
                        )
                    }
                }
            }
        }
    }

    if (selectedDevice != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onSelectDevice(null) },
            sheetState = sheetState,
            containerColor = NavySurfaceElevated
        ) {
            RawDeviceDetailSheet(
                entry = selectedDevice,
                onClose = { onSelectDevice(null) }
            )
        }
    }
}

@Composable
private fun RawDeviceCard(
    entry: ReadOnlyNodeEntry,
    onClick: () -> Unit
) {
    val previewFields = entry.fields.entries.take(3)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("device_card_${entry.key}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                            .background(ElectricBlueContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Smartphone,
                            contentDescription = null,
                            tint = ElectricBlueBright,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.key,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${entry.fields.size} raw field(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                StatusBadge(
                    label = "READ-ONLY",
                    accentColor = AmberWarning,
                    containerColor = AmberContainer,
                    leadingDot = false
                )
            }

            if (previewFields.isEmpty()) {
                Text(
                    text = AdminConstants.NOT_AVAILABLE,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkTertiary
                )
            } else {
                HorizontalDivider(color = NavyBorder.copy(alpha = 0.6f))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    previewFields.forEach { (k, v) ->
                        KeyValueRow(label = k, value = v, monoValue = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun RawDeviceDetailSheet(
    entry: ReadOnlyNodeEntry,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "/${AdminConstants.PATH_DEVICES}/${entry.key}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = ElectricBlueBright,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Raw Node Details (Read-Only)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close details")
            }
        }

        ReadOnlyModeBanner(
            detail = "Write actions are disabled until exact VIP, block, and license schema fields are confirmed."
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (entry.fields.isEmpty()) {
                    KeyValueRow("Fields", AdminConstants.NOT_AVAILABLE)
                } else {
                    entry.fields.entries.forEachIndexed { index, (k, v) ->
                        KeyValueRow(label = k, value = v, monoValue = true)
                        if (index < entry.fields.size - 1) {
                            HorizontalDivider(color = NavyBorder.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        // Disabled write action placeholders preserving visual layout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {},
                enabled = false,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = NavySurface,
                    disabledContentColor = InkTertiary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("grant_vip_button")
            ) {
                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Grant VIP (Off)")
            }

            OutlinedButton(
                onClick = {},
                enabled = false,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("revoke_vip_button")
            ) {
                Text("Revoke VIP (Off)", color = InkTertiary)
            }
        }

        Button(
            onClick = {},
            enabled = false,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                disabledContainerColor = NavySurface,
                disabledContentColor = InkTertiary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("toggle_block_device_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Block,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Block / Unblock (Disabled)")
        }
    }
}

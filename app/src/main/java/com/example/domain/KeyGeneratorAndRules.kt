package com.example.domain

import com.example.data.AdminConstants
import com.example.data.ReadOnlyAdminConfig
import com.example.data.ReadOnlyDashboardSummary
import com.example.data.ReadOnlyNodeEntry
import com.example.data.UiState
import java.util.TreeMap

/**
 * Pure domain helpers for safe Read-Only Firebase Realtime Database inspection.
 * Does NOT invent database paths, field names, placeholder keys, or fabricated counts.
 */
object ZaraAdminDomain {

    fun isAuthorizedAdminEmail(email: String?, isEmailVerified: Boolean): Boolean =
        isEmailVerified && email?.equals(AdminConstants.MASTER_ADMIN_EMAIL, ignoreCase = true) == true

    fun displayOrNotAvailable(raw: String?): String =
        raw?.trim()?.takeIf { it.isNotEmpty() } ?: AdminConstants.NOT_AVAILABLE

    /**
     * Flattens an existing Realtime Database node map into deterministic key-value strings
     * strictly using the keys actually present in the database snapshot.
     */
    fun flattenRawMap(value: Any?, prefix: String = ""): Map<String, String> {
        val result = TreeMap<String, String>()
        flattenInto(value = value, prefix = prefix, out = result, depth = 0)
        return result
    }

    private fun flattenInto(
        value: Any?,
        prefix: String,
        out: MutableMap<String, String>,
        depth: Int
    ) {
        if (depth > 5) {
            if (prefix.isNotEmpty()) out[prefix] = value?.toString() ?: AdminConstants.NOT_AVAILABLE
            return
        }
        when (value) {
            null -> if (prefix.isNotEmpty()) out[prefix] = AdminConstants.NOT_AVAILABLE
            is Map<*, *> -> {
                if (value.isEmpty() && prefix.isNotEmpty()) {
                    out[prefix] = "{}"
                } else {
                    value.forEach { (k, v) ->
                        val keyStr = k?.toString()?.takeIf { it.isNotBlank() } ?: return@forEach
                        val fullKey = if (prefix.isEmpty()) keyStr else "$prefix.$keyStr"
                        flattenInto(v, fullKey, out, depth + 1)
                    }
                }
            }
            is List<*> -> {
                if (prefix.isNotEmpty()) {
                    out[prefix] = if (value.isEmpty()) "[]" else value.joinToString(", ") { it?.toString() ?: "null" }
                }
            }
            else -> {
                if (prefix.isNotEmpty()) {
                    out[prefix] = value.toString()
                }
            }
        }
    }

    /**
     * Computes strictly factual read-only counts. Never substitutes 0 for denied,
     * loading, or errored reads.
     */
    fun buildDashboardSummary(
        adminConfigState: UiState<ReadOnlyAdminConfig>,
        devicesState: UiState<List<ReadOnlyNodeEntry>>,
        pendingPaymentsState: UiState<List<ReadOnlyNodeEntry>>
    ): ReadOnlyDashboardSummary {
        val (devicesVal, devicesCaption) = when (devicesState) {
            is UiState.Success -> devicesState.data.size.toString() to "Live keys under /devices"
            is UiState.Empty -> "0" to "Snapshot returned empty"
            is UiState.PermissionDenied -> AdminConstants.PERMISSION_DENIED to "Blocked by RTDB Rules"
            is UiState.Error -> AdminConstants.NOT_AVAILABLE to "Read failed"
            is UiState.Loading -> "…" to "Reading /devices"
        }

        val (pendingVal, pendingCaption) = when (pendingPaymentsState) {
            is UiState.Success -> pendingPaymentsState.data.size.toString() to "Live keys under /pending_payments"
            is UiState.Empty -> "0" to "Snapshot returned empty"
            is UiState.PermissionDenied -> AdminConstants.PERMISSION_DENIED to "Blocked by RTDB Rules"
            is UiState.Error -> AdminConstants.NOT_AVAILABLE to "Read failed"
            is UiState.Loading -> "…" to "Reading /pending_payments"
        }

        val (configVal, configCaption) = when (adminConfigState) {
            is UiState.Success -> adminConfigState.data.rawFields.size.toString() to "Live fields under /admin_config"
            is UiState.Empty -> "0" to "Snapshot returned empty"
            is UiState.PermissionDenied -> AdminConstants.PERMISSION_DENIED to "Blocked by RTDB Rules"
            is UiState.Error -> AdminConstants.NOT_AVAILABLE to "Read failed"
            is UiState.Loading -> "…" to "Reading /admin_config"
        }

        return ReadOnlyDashboardSummary(
            totalDevicesText = devicesVal,
            devicesCaption = devicesCaption,
            pendingPaymentsText = pendingVal,
            pendingCaption = pendingCaption,
            adminConfigKeysText = configVal,
            adminConfigCaption = configCaption,
            schemaPendingNote = "VIP, Active, Blocked, and First-Activation metrics stay Not Available until exact field names are confirmed."
        )
    }
}

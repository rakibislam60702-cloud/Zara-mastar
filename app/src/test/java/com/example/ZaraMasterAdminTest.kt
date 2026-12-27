package com.example

import com.example.data.AdminConstants
import com.example.data.ReadOnlyAdminConfig
import com.example.data.ReadOnlyNodeEntry
import com.example.data.UiState
import com.example.domain.ZaraAdminDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ZaraMasterAdminTest {

    @Test
    fun `1 admin authorization verifies exact email and email_verified flag`() {
        assertTrue(ZaraAdminDomain.isAuthorizedAdminEmail(AdminConstants.MASTER_ADMIN_EMAIL, true))
        assertTrue(ZaraAdminDomain.isAuthorizedAdminEmail("RAKIBUL74348@GMAIL.COM", true))
        assertFalse(ZaraAdminDomain.isAuthorizedAdminEmail(AdminConstants.MASTER_ADMIN_EMAIL, false))
        assertFalse(ZaraAdminDomain.isAuthorizedAdminEmail("other@example.com", true))
        assertFalse(ZaraAdminDomain.isAuthorizedAdminEmail(null, true))
        assertFalse(ZaraAdminDomain.isAuthorizedAdminEmail("", true))
    }

    @Test
    fun `2 missing values display Not Available instead of invented values`() {
        assertEquals(AdminConstants.NOT_AVAILABLE, ZaraAdminDomain.displayOrNotAvailable(""))
        assertEquals(AdminConstants.NOT_AVAILABLE, ZaraAdminDomain.displayOrNotAvailable("   "))
        assertEquals(AdminConstants.NOT_AVAILABLE, ZaraAdminDomain.displayOrNotAvailable(null))
        assertEquals("active", ZaraAdminDomain.displayOrNotAvailable("active"))
    }

    @Test
    fun `3 flattenRawMap preserves exact existing keys nested maps lists and null handling`() {
        val raw = mapOf<String, Any?>(
            "existing_flag" to true,
            "nested" to mapOf(
                "version" to 42,
                "label" to "prod"
            ),
            "tags" to listOf("a", "b"),
            "empty_list" to emptyList<String>(),
            "empty_map" to emptyMap<String, Any>(),
            "nullable_field" to null
        )

        val flattened = ZaraAdminDomain.flattenRawMap(raw)

        assertEquals("true", flattened["existing_flag"])
        assertEquals("42", flattened["nested.version"])
        assertEquals("prod", flattened["nested.label"])
        assertEquals("a, b", flattened["tags"])
        assertEquals("[]", flattened["empty_list"])
        assertEquals("{}", flattened["empty_map"])
        assertEquals(AdminConstants.NOT_AVAILABLE, flattened["nullable_field"])
        assertEquals(7, flattened.size)
    }

    @Test
    fun `4 node entry search matches key or raw field keys and values`() {
        val entry = ReadOnlyNodeEntry(
            key = "device_node_001",
            fields = mapOf("status" to "pending", "note" to "Sample")
        )

        assertTrue(entry.matchingPreview(""))
        assertTrue(entry.matchingPreview("001"))
        assertTrue(entry.matchingPreview("STATUS"))
        assertTrue(entry.matchingPreview("pending"))
        assertTrue(entry.matchingPreview("sample"))
        assertFalse(entry.matchingPreview("nonexistent"))
    }

    @Test
    fun `5 dashboard summary never substitutes fake zero for denied error or loading states`() {
        val deniedSummary = ZaraAdminDomain.buildDashboardSummary(
            adminConfigState = UiState.PermissionDenied("denied"),
            devicesState = UiState.PermissionDenied("denied"),
            pendingPaymentsState = UiState.PermissionDenied("denied")
        )
        assertEquals(AdminConstants.PERMISSION_DENIED, deniedSummary.totalDevicesText)
        assertEquals(AdminConstants.PERMISSION_DENIED, deniedSummary.pendingPaymentsText)
        assertEquals(AdminConstants.PERMISSION_DENIED, deniedSummary.adminConfigKeysText)

        val errorSummary = ZaraAdminDomain.buildDashboardSummary(
            adminConfigState = UiState.Error("network"),
            devicesState = UiState.Error("network"),
            pendingPaymentsState = UiState.Error("network")
        )
        assertEquals(AdminConstants.NOT_AVAILABLE, errorSummary.totalDevicesText)
        assertEquals(AdminConstants.NOT_AVAILABLE, errorSummary.pendingPaymentsText)
        assertEquals(AdminConstants.NOT_AVAILABLE, errorSummary.adminConfigKeysText)

        val loadingSummary = ZaraAdminDomain.buildDashboardSummary(
            adminConfigState = UiState.Loading,
            devicesState = UiState.Loading,
            pendingPaymentsState = UiState.Loading
        )
        assertEquals("…", loadingSummary.totalDevicesText)
        assertEquals("…", loadingSummary.pendingPaymentsText)
        assertEquals("…", loadingSummary.adminConfigKeysText)
    }

    @Test
    fun `6 dashboard summary reports exact live counts and honest empty zero`() {
        val summary = ZaraAdminDomain.buildDashboardSummary(
            adminConfigState = UiState.Success(ReadOnlyAdminConfig(mapOf("k1" to "v1", "k2" to "v2"))),
            devicesState = UiState.Success(
                listOf(
                    ReadOnlyNodeEntry("d1", mapOf("a" to "1")),
                    ReadOnlyNodeEntry("d2", mapOf("b" to "2")),
                    ReadOnlyNodeEntry("d3", mapOf("c" to "3"))
                )
            ),
            pendingPaymentsState = UiState.Empty
        )

        assertEquals("3", summary.totalDevicesText)
        assertEquals("0", summary.pendingPaymentsText)
        assertEquals("2", summary.adminConfigKeysText)
    }

    @Test
    fun `7 firebase constants match verified existing project and read-only paths`() {
        assertEquals("rakib-ai-keyboard", AdminConstants.FIREBASE_PROJECT_ID)
        assertEquals(
            "https://rakib-ai-keyboard-default-rtdb.firebaseio.com",
            AdminConstants.RTDB_URL
        )
        assertEquals(
            "1:299579414302:android:1ad7ab7eef8bf3d8435b0f",
            AdminConstants.FIREBASE_APP_ID
        )
        assertEquals("admin_config", AdminConstants.PATH_ADMIN_CONFIG)
        assertEquals("devices", AdminConstants.PATH_DEVICES)
        assertEquals("pending_payments", AdminConstants.PATH_PENDING_PAYMENTS)
    }
}

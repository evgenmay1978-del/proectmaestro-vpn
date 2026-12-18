package com.maestrovpn.tv.whitelist

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoFailoverTest {
    @After
    fun tearDown() {
        AutoFailover.reset()
    }

    @Test
    fun matchesOnlyRealOutboundDialFailures() {
        assertTrue(
            AutoFailover.isFailoverError(
                2,
                "outbound/urltest[auto]: dial rmnet_data0 (30): dial tcp 193.168.3.188:443: connect: connection refused",
            ),
        )
        assertTrue(
            AutoFailover.isFailoverError(
                2,
                "outbound/urltest[Автовыбор]: dial wlan0 (16): dial tcp 193.168.3.188:443: connect: connection refused",
            ),
        )
        assertTrue(
            AutoFailover.isFailoverError(
                2,
                "connection: open connection to i.ytimg.com:443 using outbound/vless[WL]: dial tcp 1.2.3.4:443: i/o timeout",
            ),
        )
        assertTrue(
            AutoFailover.isFailoverError(
                2,
                "connection: open connection to youtube.com:443 using outbound/hysteria2[WL · Оркан]: dial udp 1.2.3.4:443: i/o timeout",
            ),
        )
        assertFalse(
            AutoFailover.isFailoverError(
                2,
                "connection: open connection to 1.2.3.4:443 using outbound/vless[WL]: operation was canceled",
            ),
        )
        assertFalse(
            AutoFailover.isFailoverError(
                4,
                "outbound/urltest[auto]: dial tcp 1.2.3.4:443: connect: connection refused",
            ),
        )
    }

    @Test
    fun extractsOutboundTagFromDialError() {
        assertEquals(
            "WL · OasisNet · 🇫🇷 Франция",
            AutoFailover.extractFailedTag(
                "connection: open connection to 34.107.238.235:443 using outbound/vless[WL · OasisNet · 🇫🇷 Франция]: dial tcp 85.193.90.232:443: connect: connection refused",
            ),
        )
        assertNull(AutoFailover.extractFailedTag("outbound/urltest[auto]: dial tcp 1.2.3.4:443: i/o timeout"))
        assertNull(AutoFailover.extractFailedTag("outbound/urltest[Автовыбор]: dial tcp 1.2.3.4:443: connect: connection refused"))
    }

    @Test
    fun immediateFallbackPicksFastestHealthyNodeAndSkipsFailed() {
        AutoFailover.onGroupsUpdated(
            selectSelected = "auto",
            autoSelected = "WL · OasisNet · 🇫🇷 Франция",
            selectMembers = setOf("auto", "Автовыбор", "WL · OasisNet · 🇫🇷 Франция", "WL · 🇵🇱 Оркан", "🇩🇪 Akonit"),
            autoCandidates = listOf(
                "WL · OasisNet · 🇫🇷 Франция" to 120,
                "🇩🇪 Akonit" to 196,
                "WL · 🇵🇱 Оркан" to 154,
            ),
        )
        assertEquals("WL · 🇵🇱 Оркан", AutoFailover.pickImmediateFallback("WL · OasisNet · 🇫🇷 Франция", 10_000L))
        // If Оркан also fails within 60 s, next pick skips both and picks Akonit.
        assertEquals("🇩🇪 Akonit", AutoFailover.pickImmediateFallback("WL · 🇵🇱 Оркан", 15_000L))
    }

    @Test
    fun immediateFallbackWorksForOwnAutoGroup() {
        AutoFailover.onGroupsUpdated(
            selectSelected = "Автовыбор",
            autoSelected = "🇩🇪 Akonit",
            selectMembers = setOf("auto", "Автовыбор", "WL · OasisNet · 🇩🇪 Германия", "WL · OasisNet · 🇬🇧 Великобритания", "WL · 🇵🇱 Оркан"),
            autoCandidates = listOf("🇩🇪 Akonit" to 196),
            ownAutoSelected = "WL · OasisNet · 🇩🇪 Германия",
            ownAutoCandidates = listOf(
                "WL · OasisNet · 🇩🇪 Германия" to 120,
                "WL · OasisNet · 🇬🇧 Великобритания" to 220,
                "WL · 🇵🇱 Оркан" to 150,
            ),
        )
        assertEquals("WL · 🇵🇱 Оркан", AutoFailover.pickImmediateFallback("WL · OasisNet · 🇩🇪 Германия", 10_000L))
        assertEquals("WL · OasisNet · 🇬🇧 Великобритания", AutoFailover.pickImmediateFallback("WL · 🇵🇱 Оркан", 15_000L))
        // When all own candidates are banned, falls back to "auto" group.
        assertEquals("auto", AutoFailover.pickImmediateFallback("WL · OasisNet · 🇬🇧 Великобритания", 20_000L))
    }

    @Test
    fun immediateFallbackRespectsManualUserSelection() {
        AutoFailover.onGroupsUpdated(
            selectSelected = "WL · 🇵🇱 Оркан",
            autoSelected = "WL · OasisNet · 🇫🇷 Франция",
            selectMembers = setOf("auto", "WL · 🇵🇱 Оркан", "🇩🇪 Akonit"),
            autoCandidates = listOf("🇩🇪 Akonit" to 196),
        )
        assertNull(AutoFailover.pickImmediateFallback("WL · 🇵🇱 Оркан", 10_000L))
    }

    @Test
    fun triggersAfterThreeErrorsInWindowAndRespectsCooldown() {
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(1_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(3_000L))
        assertTrue(AutoFailover.recordErrorAndShouldTrigger(5_000L))

        assertFalse(AutoFailover.recordErrorAndShouldTrigger(10_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(11_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(12_000L))

        assertFalse(AutoFailover.recordErrorAndShouldTrigger(36_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(37_000L))
        assertTrue(AutoFailover.recordErrorAndShouldTrigger(38_000L))
    }

    @Test
    fun staleErrorsOutsideWindowDoNotAccumulate() {
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(1_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(2_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(17_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(18_000L))
        assertTrue(AutoFailover.recordErrorAndShouldTrigger(19_000L))
    }

    @Test
    fun interfaceChangeTriggersOnlyOnActualHandoff() {
        assertNull(AutoFailover.recordInterfaceChange("wlan0", 1_000L))
        assertNull(AutoFailover.recordInterfaceChange("wlan0", 5_000L))
        assertEquals("wlan0->rmnet_data0", AutoFailover.recordInterfaceChange("rmnet_data0", 6_000L))
        assertNull(AutoFailover.recordInterfaceChange("rmnet_data0", 8_000L))
        assertEquals("rmnet_data0->wlan0", AutoFailover.recordInterfaceChange("wlan0", 10_000L))
    }

    @Test
    fun restoresSelectAfterUrlTestMovesAutoGroupOffFailedNode() {
        val failed = "WL · OasisNet · 🇸🇪 Швеция"
        val fallback = "WL · OasisNet · 🇫🇮 Финляндия"
        val recovered = "Barev · 🇸🇪 Sweden"
        val members = setOf("auto", "Автовыбор", failed, fallback, recovered)
        val candidates = listOf(failed to 100, fallback to 120, recovered to 140)

        AutoFailover.onGroupsUpdated(
            selectSelected = "auto",
            autoSelected = failed,
            selectMembers = members,
            autoCandidates = candidates,
        )
        assertEquals(fallback, AutoFailover.pickImmediateFallback(failed, 10_000L))
        AutoFailover.onOwnFallbackSelected("auto", fallback, failed)

        // Engine applied our fallback pin while the urlTest group is still on the failed node.
        assertNull(
            AutoFailover.onGroupsUpdated(
                selectSelected = fallback,
                autoSelected = failed,
                selectMembers = members,
                autoCandidates = candidates,
            ),
        )

        // urlTest completed and the auto group moved to a healthy node: return select to auto.
        assertEquals(
            "auto",
            AutoFailover.onGroupsUpdated(
                selectSelected = fallback,
                autoSelected = recovered,
                selectMembers = members,
                autoCandidates = candidates,
            ),
        )
        assertNull(
            AutoFailover.onGroupsUpdated(
                selectSelected = "auto",
                autoSelected = recovered,
                selectMembers = members,
                autoCandidates = candidates,
            ),
        )
    }

    @Test
    fun restoresAfterRecentlyFailedBanExpires() {
        val failed = "WL · OasisNet · 🇸🇪 Швеция"
        val fallback = "WL · OasisNet · 🇫🇮 Финляндия"
        val recovered = "Barev · 🇸🇪 Sweden"
        val members = setOf("auto", "Автовыбор", failed, fallback, recovered)
        val candidates = listOf(failed to 100, fallback to 120, recovered to 140)

        AutoFailover.onGroupsUpdated(
            selectSelected = "auto",
            autoSelected = failed,
            selectMembers = members,
            autoCandidates = candidates,
            clockMs = 10_000L,
        )
        assertEquals(fallback, AutoFailover.pickImmediateFallback(failed, 10_000L))
        AutoFailover.onOwnFallbackSelected("auto", fallback, failed)
        assertNull(
            AutoFailover.onGroupsUpdated(
                selectSelected = fallback,
                autoSelected = failed,
                selectMembers = members,
                autoCandidates = candidates,
                clockMs = 11_000L,
            ),
        )

        // A node that failed earlier is temporarily banned; urlTest selects it while the ban is fresh.
        assertEquals(fallback, AutoFailover.pickImmediateFallback(recovered, 15_000L))
        assertNull(
            AutoFailover.onGroupsUpdated(
                selectSelected = fallback,
                autoSelected = recovered,
                selectMembers = members,
                autoCandidates = candidates,
                clockMs = 20_000L,
            ),
        )
        // Once the ban expires, group updates alone must restore select to auto (no new failure needed).
        assertEquals(
            "auto",
            AutoFailover.onGroupsUpdated(
                selectSelected = fallback,
                autoSelected = recovered,
                selectMembers = members,
                autoCandidates = candidates,
                clockMs = 80_001L,
            ),
        )
    }

    @Test
    fun allowsNextFallbackWhenOwnFallbackNodeFails() {
        val failed = "WL · OasisNet · 🇸🇪 Швеция"
        val fallback1 = "WL · OasisNet · 🇫🇮 Финляндия"
        val fallback2 = "Barev · 🇸🇪 Sweden"
        val members = setOf("auto", "Автовыбор", failed, fallback1, fallback2)
        val candidates = listOf(failed to 100, fallback1 to 120, fallback2 to 150)

        AutoFailover.onGroupsUpdated(
            selectSelected = "auto",
            autoSelected = failed,
            selectMembers = members,
            autoCandidates = candidates,
        )
        assertEquals(fallback1, AutoFailover.pickImmediateFallback(failed, 10_000L))
        AutoFailover.onOwnFallbackSelected("auto", fallback1, failed)
        AutoFailover.onGroupsUpdated(
            selectSelected = fallback1,
            autoSelected = failed,
            selectMembers = members,
            autoCandidates = candidates,
        )

        assertEquals(fallback2, AutoFailover.pickImmediateFallback(fallback1, 15_000L))
    }

    @Test
    fun manualSelectionIsNotRestoredOrOverriddenAfterOwnFallback() {
        val failed = "WL · OasisNet · 🇸🇪 Швеция"
        val fallback = "WL · OasisNet · 🇫🇮 Финляндия"
        val recovered = "Barev · 🇸🇪 Sweden"
        val manual = "🇩🇪 Akonit"
        val members = setOf("auto", "Автовыбор", failed, fallback, recovered, manual)
        val candidates = listOf(failed to 100, fallback to 120, recovered to 140)

        AutoFailover.onGroupsUpdated(
            selectSelected = "auto",
            autoSelected = failed,
            selectMembers = members,
            autoCandidates = candidates,
        )
        AutoFailover.onOwnFallbackSelected("auto", fallback, failed)
        assertNull(
            AutoFailover.onGroupsUpdated(
                selectSelected = manual,
                autoSelected = recovered,
                selectMembers = members,
                autoCandidates = candidates,
            ),
        )
        assertNull(AutoFailover.pickImmediateFallback(manual, 15_000L))
    }
}

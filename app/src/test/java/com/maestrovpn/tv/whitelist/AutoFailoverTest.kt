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
                "connection: open connection to i.ytimg.com:443 using outbound/vless[WL]: dial tcp 1.2.3.4:443: i/o timeout",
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
    fun triggersAfterThreeErrorsInWindowAndRespectsCooldown() {
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(1_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(3_000L))
        assertTrue(AutoFailover.recordErrorAndShouldTrigger(5_000L))

        // Inside 30s cooldown: must not flap.
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(10_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(11_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(12_000L))

        // After cooldown (5_000 + 30_000 = 35_000): fresh burst triggers again.
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(36_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(37_000L))
        assertTrue(AutoFailover.recordErrorAndShouldTrigger(38_000L))
    }

    @Test
    fun staleErrorsOutsideWindowDoNotAccumulate() {
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(1_000L))
        assertFalse(AutoFailover.recordErrorAndShouldTrigger(2_000L))
        // 15s later -> previous two expired.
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
}

package com.maestrovpn.tv.compose.screen.tvhome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneServerListTest {
    @Test fun mergesAllProvidersOfSameCountryAndDropsAutoTags() {
        val tags = listOf(
            "auto",
            "WL · 🇩🇪 ⚡️ Хёллентэлер - Германия (резерв)",
            "OasisNet · 🇩🇪 Германия",
            "🇩🇪 · Wi-Fi · Германия #1",
            "🇩🇪 · WiFi · (DE-3 + Torrent)",
            "Barev · 🇸🇪 💎├ Sweden 🫎",
            "🇸🇪 · WiFi · (SE + Torrent)",
            "🇫🇮 · WiFi · (FI-1)",
        )
        val xhttpTags = setOf("🇩🇪 · Wi-Fi · Германия #1", "🇩🇪 · WiFi · (DE-3 + Torrent)", "🇸🇪 · WiFi · (SE + Torrent)", "🇫🇮 · WiFi · (FI-1)")
        val delays = mapOf(
            "OasisNet · 🇩🇪 Германия" to 45,
            "WL · 🇩🇪 ⚡️ Хёллентэлер - Германия (резерв)" to 120,
            "Barev · 🇸🇪 💎├ Sweden 🫎" to 38,
        )
        val xhttpDelays = mapOf(
            "🇩🇪 · WiFi · (DE-3 + Torrent)" to 65,
            "🇸🇪 · WiFi · (SE + Torrent)" to 90,
            "🇫🇮 · WiFi · (FI-1)" to 80,
        )

        val groups = buildPhoneCountryGroups(
            tags = tags,
            selected = "🇩🇪 · WiFi · (DE-3 + Torrent)",
            showCdnServers = false,
            delays = delays,
            types = mapOf("OasisNet · 🇩🇪 Германия" to "vless", "Barev · 🇸🇪 💎├ Sweden 🫎" to "vless"),
            isSubXhttp = { it in xhttpTags },
            subXhttpDelay = { xhttpDelays[it] },
            subXhttpAttempted = { it == "🇩🇪 · Wi-Fi · Германия #1" },
        )

        // Sorted by bestPing: Швеция (38), Германия (45), Финляндия (80). No "Другие" from "auto".
        assertEquals(listOf("Швеция", "Германия", "Финляндия"), groups.map { it.key })

        val germany = groups[1]
        assertEquals("🇩🇪", germany.flag)
        assertEquals(45, germany.bestPing)
        assertTrue(germany.hasSelected)
        assertEquals(4, germany.entries.size)
        // Sorted by latency: 45 → 65 → 120 → unavailable last.
        assertEquals(listOf(45, 65, 120, null), germany.entries.map { it.ping })
        assertTrue(germany.entries.last().unavailable)
        // Distinct child titles instead of repeating "Германия".
        assertEquals(
            listOf("Сервер 1", "Сервер 2 · Торрент", "Сервер 3 · Резерв", "Сервер 4"),
            germany.entries.map { it.nodeTitle },
        )
    }

    @Test fun preservesCitySubtitlesAndPlacesOtherGroupLast() {
        val tags = listOf(
            "JFL · 🇺🇸 США · Нью-Йорк",
            "JFL · 🇺🇸 США · Майами",
            "JFL · Резерв",
        )
        val groups = buildPhoneCountryGroups(
            tags = tags,
            selected = null,
            showCdnServers = false,
            delays = mapOf("JFL · Резерв" to 15),
            isSubXhttp = { false },
            subXhttpDelay = { null },
            subXhttpAttempted = { false },
        )

        assertEquals(listOf("США", OTHER_COUNTRY_GROUP), groups.map { it.key })
        assertEquals(listOf("Майами", "Нью-Йорк"), groups[0].entries.map { it.nodeTitle })
        assertFalse(groups[0].hasSelected)
    }
}

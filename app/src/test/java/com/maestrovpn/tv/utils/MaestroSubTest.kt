package com.maestrovpn.tv.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MaestroSubTest {
    @Test
    fun appendsDeviceAndMobilePlatform() {
        assertEquals(
            "https://example.test/sub/token?device=d-123&platform=mobile",
            MaestroSub.withDeviceMetadata("https://example.test/sub/token", "d-123", "mobile"),
        )
    }

    @Test
    fun preservesExistingDeviceAndAddsTvPlatform() {
        assertEquals(
            "https://example.test/sub/token?device=existing&platform=tv",
            MaestroSub.withDeviceMetadata("https://example.test/sub/token?device=existing", "new", "tv"),
        )
    }

    @Test
    fun isIdempotentAndPreservesCallerPlatform() {
        val url = "https://example.test/sub/token?platform=tv&device=existing"
        assertEquals(url, MaestroSub.withDeviceMetadata(url, "new", "mobile"))
    }

    @Test
    fun insertsMarkersBeforeFragmentAndKeepsExistingQuery() {
        assertEquals(
            "https://example.test/sub/token?app=karing&device=d-123&platform=mobile#section",
            MaestroSub.withDeviceMetadata(
                "https://example.test/sub/token?app=karing#section",
                "d-123",
                "mobile",
            ),
        )
    }

    @Test
    fun cdnEndpointsAreEmptyAfterDecommission() {
        val panel = com.maestrovpn.tv.BuildConfig.BACKEND_URL.trimEnd('/')
        assertTrue(MaestroSub.isCanonicalSubscription("$panel/sub/token?device=d-123"))
        assertFalse(MaestroSub.isCanonicalSubscription("https://other.example/sub/token"))
        assertNull(MaestroSub.cdnFallbackUrl("$panel/sub/token?device=d-123"))
        assertTrue(MaestroSub.CDN_EDGE_ADDRESSES.isEmpty())
        assertTrue(MaestroSub.cdnEndpoints("$panel/sub/token?device=d-123", "/cabinet/api/runtime").isEmpty())
    }

    @Test
    fun cdnEndpointsAreEmptyForForeignSubscriptions() {
        assertTrue(MaestroSub.cdnEndpoints("https://other.example/sub/token").isEmpty())
    }

    @Test
    fun endpointSuffixPrecedesDeviceAndPlatformQuery() {
        assertEquals(
            "https://example.test/sub/token/info?device=d-123&platform=mobile",
            MaestroSub.endpoint(
                "https://example.test/sub/token?device=d-123&platform=mobile",
                "info",
            ),
        )
    }
}

package com.nuvio.app.features.streams

import com.nuvio.app.features.addons.AddonManifest
import com.nuvio.app.features.addons.AddonResource
import com.nuvio.app.features.addons.supportsResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AddonChannelResolverTest {
    @Test
    fun `link parser splits on the last parenthesis`() {
        assertEquals(
            AddonChannelLink(channelName = "Canal (Regional)", addonName = "Meu Addon"),
            parseAddonChannelLink("  Canal (Regional) (Meu Addon)  "),
        )
        assertNull(parseAddonChannelLink("Canal sem addon"))
        assertNull(parseAddonChannelLink("(Addon)"))
        assertNull(parseAddonChannelLink("Canal ()"))
    }

    @Test
    fun `channel normalization is accent and whitespace insensitive but exact`() {
        assertEquals(normalizeAddonChannelName("  SÃO   PAULO "), normalizeAddonChannelName("sao paulo"))
        assertEquals(normalizeAddonChannelName("ESPN"), normalizeAddonChannelName(" espn "))
        assertFalse(normalizeAddonChannelName("ESPN") == normalizeAddonChannelName("ESPN 2"))
        assertFalse(normalizeAddonChannelName("SporTV") == normalizeAddonChannelName("SporTV 2"))
        assertFalse(normalizeAddonChannelName("Paramount+") == normalizeAddonChannelName("Paramount+ 2"))
    }

    @Test
    fun `stream resource compatibility validates resource type and channel id prefix`() {
        val manifest = AddonManifest(
            id = "channels",
            name = "Channels",
            description = "",
            version = "1",
            resources = listOf(AddonResource("stream", listOf("channel"), listOf("ch:"))),
            types = listOf("channel"),
            transportUrl = "https://example.com/manifest.json",
        )
        assertTrue(manifest.supportsResource("stream", "channel", "ch:espn"))
        assertFalse(manifest.supportsResource("stream", "channel", "tt123"))
        assertFalse(manifest.supportsResource("stream", "movie", "ch:espn"))
        assertFalse(manifest.supportsResource("catalog", "channel", "ch:espn"))
    }

    @Test
    fun `explicit IDs are accepted only when stream channel resource and prefix match`() {
        val manifest = AddonManifest(
            id = "fenix",
            name = "Fenix TV",
            description = "",
            version = "1",
            resources = listOf(AddonResource("stream", listOf("channel"), listOf("tv:fenix:"))),
            types = listOf("channel"),
            transportUrl = "https://example.com/manifest.json",
        )

        assertEquals(
            listOf("tv:fenix:espn", "tv:fenix:espn4"),
            supportedExplicitChannelIds(
                manifest,
                listOf("tv:fenix:espn", "tv:fenix:espn4", "tv:other:espn", "tt123", "tv:fenix:espn")
            )
        )
    }

    @Test
    fun `catalog name fallback is used when explicit IDs are absent or incompatible`() {
        assertTrue(shouldUseChannelCatalogFallback(emptyList()))
        assertFalse(shouldUseChannelCatalogFallback(listOf("tv:fenix:espn")))
    }

    @Test
    fun `catalog cache returns values until ttl expires`() {
        var now = 1_000L
        val cache = AddonChannelCatalogCache<String>(ttlMs = 500L, nowMs = { now })
        assertNull(cache.get("addon|catalog"))
        cache.put("addon|catalog", "cached catalog")
        assertEquals("cached catalog", cache.get("addon|catalog"))
        now += 499L
        assertEquals("cached catalog", cache.get("addon|catalog"))
        now += 1L
        assertNull(cache.get("addon|catalog"))
    }
}

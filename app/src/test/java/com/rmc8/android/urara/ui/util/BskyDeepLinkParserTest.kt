package com.rmc8.android.urara.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BskyDeepLinkParserTest {

    @Test
    fun `parses profile post feed list and starter pack links`() {
        assertEquals(
            BskyDeepLink.Profile("alice.bsky.social"),
            BskyDeepLinkParser.parse("https://bsky.app/profile/alice.bsky.social"),
        )
        assertEquals(
            BskyDeepLink.Post("did:plc:abc", "3k2la"),
            BskyDeepLinkParser.parse("https://bsky.app/profile/did:plc:abc/post/3k2la"),
        )
        assertEquals(
            BskyDeepLink.Feed("alice.bsky.social", "feed1"),
            BskyDeepLinkParser.parse("https://www.bsky.app/profile/alice.bsky.social/feed/feed1"),
        )
        assertEquals(
            BskyDeepLink.GraphList("alice.bsky.social", "list1"),
            BskyDeepLinkParser.parse("https://bsky.app/profile/alice.bsky.social/lists/list1"),
        )
        assertEquals(
            BskyDeepLink.StarterPack("alice.bsky.social", "pack1"),
            BskyDeepLinkParser.parse("https://bsky.app/profile/alice.bsky.social/starter-pack/pack1"),
        )
        assertEquals(
            BskyDeepLink.StarterPack("alice.bsky.social", "pack1"),
            BskyDeepLinkParser.parse("https://bsky.app/starter-pack/alice.bsky.social/pack1"),
        )
    }

    @Test
    fun `rejects unsupported schemes hosts and paths`() {
        assertNull(BskyDeepLinkParser.parse(null))
        assertNull(BskyDeepLinkParser.parse("   "))
        assertNull(BskyDeepLinkParser.parse("http://bsky.app/profile/alice.bsky.social"))
        assertNull(BskyDeepLinkParser.parse("https://evil.example/profile/alice.bsky.social"))
        assertNull(BskyDeepLinkParser.parse("https://bsky.app/"))
        assertNull(BskyDeepLinkParser.parse("https://bsky.app/profile"))
        assertNull(BskyDeepLinkParser.parse("not a url"))
    }

    @Test
    fun `rejects invalid actor and record key characters`() {
        assertNull(BskyDeepLinkParser.parse("https://bsky.app/profile/alice%20smith"))
        assertNull(BskyDeepLinkParser.parse("https://bsky.app/profile/alice.bsky.social/post/bad*key"))
        assertNull(BskyDeepLinkParser.parse("https://bsky.app/profile/alice.bsky.social/post/"))
    }
}

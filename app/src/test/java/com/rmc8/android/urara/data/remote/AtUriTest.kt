package com.rmc8.android.urara.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AtUriTest {
    @Test
    fun `parses authority collection and rkey`() {
        val uri = AtUri.parse("at://did:plc:abc/app.bsky.feed.post/3k2l3k4")
        assertEquals("did:plc:abc", uri?.authority)
        assertEquals("app.bsky.feed.post", uri?.collection)
        assertEquals("3k2l3k4", uri?.rkey)
    }

    @Test
    fun `returns null for non AT-URI input`() {
        assertNull(AtUri.parse("https://example.com/post/1"))
        assertNull(AtUri.parse("at://"))
        assertEquals("3k2l3k4", AtUri.rkeyOf("at://did:plc:abc/app.bsky.feed.post/3k2l3k4"))
        assertNull(AtUri.rkeyOf("not-a-uri"))
    }
}

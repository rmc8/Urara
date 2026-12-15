package com.rmc8.android.urara.ui.util

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RichTextFacetBuilderTest {

    @Test
    fun `buildFacets generates UTF-8 byte offsets for link mention and tag`() = runTest {
        val text = "こんにちは🌸 @alice.bsky.social と https://bsky.app/profile #urara。"
        val facets = RichTextFacetBuilder.buildFacets(text) { handle ->
            if (handle == "alice.bsky.social") "did:plc:alice123" else null
        }

        assertEquals(3, facets.size)

        val mention = facets[0]
        val mentionStart = "こんにちは🌸 ".toByteArray(Charsets.UTF_8).size
        val mentionEnd = mentionStart + "@alice.bsky.social".toByteArray(Charsets.UTF_8).size
        assertEquals(mentionStart, mention.index.byteStart)
        assertEquals(mentionEnd, mention.index.byteEnd)
        assertEquals("app.bsky.richtext.facet#mention", mention.features.first()[$$"$type"]?.jsonPrimitive?.content)
        assertEquals("did:plc:alice123", mention.features.first()["did"]?.jsonPrimitive?.content)

        val link = facets[1]
        val linkStart = "こんにちは🌸 @alice.bsky.social と ".toByteArray(Charsets.UTF_8).size
        val linkEnd = linkStart + "https://bsky.app/profile".toByteArray(Charsets.UTF_8).size
        assertEquals(linkStart, link.index.byteStart)
        assertEquals(linkEnd, link.index.byteEnd)
        assertEquals("https://bsky.app/profile", link.features.first()["uri"]?.jsonPrimitive?.content)

        val tag = facets[2]
        val tagStart = "こんにちは🌸 @alice.bsky.social と https://bsky.app/profile ".toByteArray(Charsets.UTF_8).size
        val tagEnd = tagStart + "#urara".toByteArray(Charsets.UTF_8).size
        assertEquals(tagStart, tag.index.byteStart)
        assertEquals(tagEnd, tag.index.byteEnd)
        assertEquals("urara", tag.features.first()["tag"]?.jsonPrimitive?.content)
    }

    @Test
    fun `buildFacets skips unresolved mentions and trims trailing URL punctuation`() = runTest {
        val text = "See (https://example.com/a?b=1), @unknown.bsky.social!"
        val facets = RichTextFacetBuilder.buildFacets(text) { null }

        assertEquals(1, facets.size)
        assertEquals("https://example.com/a?b=1", facets.first().features.first()["uri"]?.jsonPrimitive?.content)
    }

    @Test
    fun `extractFirstUrl returns trimmed URL or null`() {
        assertEquals(
            "https://example.com/post",
            RichTextFacetBuilder.extractFirstUrl("Check this https://example.com/post。"),
        )
        assertNull(RichTextFacetBuilder.extractFirstUrl("No links here #urara"))
    }
}

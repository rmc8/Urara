package com.rmc8.android.urara.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkMetadataParserTest {
    @Test
    fun `parse extracts OpenGraph metadata and resolves relative image URL`() {
        val html =
            """
            <html>
              <head>
                <title>Fallback Title</title>
                <meta property="og:title" content="Urara &amp; Bluesky" />
                <meta property="og:description" content="A fast Kotlin client." />
                <meta property="og:image" content="/assets/preview.png" />
              </head>
            </html>
            """.trimIndent()

        val preview = LinkMetadataParser.parse("https://example.com/blog/post", html)

        assertEquals("https://example.com/blog/post", preview.uri)
        assertEquals("Urara & Bluesky", preview.title)
        assertEquals("A fast Kotlin client.", preview.description)
        assertEquals("https://example.com/assets/preview.png", preview.thumbUrl)
    }

    @Test
    fun `parse falls back to title tag when og_title is absent`() {
        val html =
            """
            <html>
              <head>
                <title>  Simple   Page Title  </title>
                <meta name="description" content="Summary text" />
              </head>
            </html>
            """.trimIndent()

        val preview = LinkMetadataParser.parse("https://example.com", html)

        assertEquals("Simple Page Title", preview.title)
        assertEquals("Summary text", preview.description)
    }
}

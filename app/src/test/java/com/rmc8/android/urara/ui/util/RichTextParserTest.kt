package com.rmc8.android.urara.ui.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import com.rmc8.android.urara.data.remote.model.ByteSlice
import com.rmc8.android.urara.data.remote.model.Facet
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Test

class RichTextParserTest {
    @Test
    fun `buildRichText maps UTF-8 byte offsets accurately with Japanese and emoji`() {
        val text = "こんにちは🌸 #urara です"
        val tag = "#urara"
        val prefixBytes = "こんにちは🌸 ".toByteArray(Charsets.UTF_8).size
        val tagBytes = tag.toByteArray(Charsets.UTF_8).size

        val result =
            buildRichText(
                text = text,
                facets = listOf(Facet(index = ByteSlice(byteStart = prefixBytes, byteEnd = prefixBytes + tagBytes))),
                accentColor = Color.Blue,
            )

        assertEquals(1, result.spanStyles.size)
        val span = result.spanStyles.first()
        assertEquals(tag, text.substring(span.start, span.end))
        assertEquals(Color.Blue, span.item.color)
    }

    @Test
    fun `buildRichText clamps out of range byte offsets safely`() {
        val text = "hello"
        val result =
            buildRichText(
                text = text,
                facets = listOf(Facet(index = ByteSlice(byteStart = 0, byteEnd = 999))),
                accentColor = Color.Red,
            )

        assertEquals(1, result.spanStyles.size)
        val span = result.spanStyles.first()
        assertEquals("hello", text.substring(span.start, span.end))
    }

    @Test
    fun `buildRichText attaches LinkAnnotation for link facets`() {
        val text = "サイト https://bsky.app を見る"
        val url = "https://bsky.app"
        val prefixBytes = "サイト ".toByteArray(Charsets.UTF_8).size
        val urlBytes = url.toByteArray(Charsets.UTF_8).size
        val linkFeature =
            buildJsonObject {
                put("\$type", "app.bsky.richtext.facet#link")
                put("uri", url)
            }

        val result =
            buildRichText(
                text = text,
                facets =
                    listOf(
                        Facet(
                            index = ByteSlice(byteStart = prefixBytes, byteEnd = prefixBytes + urlBytes),
                            features = listOf(linkFeature),
                        ),
                    ),
                accentColor = Color.Blue,
            )

        val annotations = result.getLinkAnnotations(0, text.length)
        assertEquals(1, annotations.size)
        val link = annotations.first().item as LinkAnnotation.Url
        assertEquals(url, link.url)
        assertEquals(url, text.substring(annotations.first().start, annotations.first().end))
    }
}

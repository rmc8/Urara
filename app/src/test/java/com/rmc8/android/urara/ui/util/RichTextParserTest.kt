package com.rmc8.android.urara.ui.util

import androidx.compose.ui.graphics.Color
import com.rmc8.android.urara.data.remote.model.ByteSlice
import com.rmc8.android.urara.data.remote.model.Facet
import org.junit.Assert.assertEquals
import org.junit.Test

class RichTextParserTest {

    @Test
    fun `buildRichText maps UTF-8 byte offsets accurately with Japanese and emoji`() {
        val text = "こんにちは🌸 #urara です"
        val tag = "#urara"
        val prefixBytes = "こんにちは🌸 ".toByteArray(Charsets.UTF_8).size
        val tagBytes = tag.toByteArray(Charsets.UTF_8).size

        val result = buildRichText(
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
        val result = buildRichText(
            text = text,
            facets = listOf(Facet(index = ByteSlice(byteStart = 0, byteEnd = 999))),
            accentColor = Color.Red,
        )

        assertEquals(1, result.spanStyles.size)
        val span = result.spanStyles.first()
        assertEquals("hello", text.substring(span.start, span.end))
    }
}

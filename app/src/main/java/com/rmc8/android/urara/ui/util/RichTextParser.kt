package com.rmc8.android.urara.ui.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import com.rmc8.android.urara.data.remote.model.Facet
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Bluesky の UTF-8 バイトオフセットに基づく Facet を Compose の AnnotatedString に変換する。
 */
fun buildRichText(
    text: String,
    facets: List<Facet>,
    accentColor: Color,
    onMentionClick: ((String) -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null,
): AnnotatedString {
    if (text.isEmpty() || facets.isEmpty()) return AnnotatedString(text)

    val utf8Bytes = text.toByteArray(Charsets.UTF_8)
    val byteToCharIndex = IntArray(utf8Bytes.size + 1)
    var byteIndex = 0
    var charIndex = 0
    while (charIndex < text.length) {
        val codePoint = text.codePointAt(charIndex)
        val charCount = Character.charCount(codePoint)
        val byteLen =
            when {
                codePoint <= 0x7F -> 1
                codePoint <= 0x7FF -> 2
                codePoint <= 0xFFFF -> 3
                else -> 4
            }
        repeat(byteLen) { offset ->
            if (byteIndex + offset < byteToCharIndex.size) {
                byteToCharIndex[byteIndex + offset] = charIndex
            }
        }
        byteIndex += byteLen
        charIndex += charCount
    }
    byteToCharIndex[utf8Bytes.size] = text.length

    return buildAnnotatedString {
        append(text)
        facets.forEach { facet ->
            val startByte = facet.index.byteStart.coerceIn(0, utf8Bytes.size)
            val endByte = facet.index.byteEnd.coerceIn(startByte, utf8Bytes.size)
            val startChar = byteToCharIndex[startByte]
            val endChar = byteToCharIndex[endByte]
            if (startChar < endChar) {
                val linkUri =
                    facet.features.firstNotNullOfOrNull { feature ->
                        val type = feature["\$type"]?.jsonPrimitive?.contentOrNull
                        if (type == "app.bsky.richtext.facet#link") {
                            feature["uri"]
                                ?.jsonPrimitive
                                ?.contentOrNull
                                ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
                        } else {
                            null
                        }
                    }

                val mentionActor =
                    facet.features.firstNotNullOfOrNull { feature ->
                        val type = feature["\$type"]?.jsonPrimitive?.contentOrNull
                        if (type == "app.bsky.richtext.facet#mention") {
                            feature["did"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        } else {
                            null
                        }
                    }

                val tagName =
                    facet.features.firstNotNullOfOrNull { feature ->
                        val type = feature["\$type"]?.jsonPrimitive?.contentOrNull
                        if (type == "app.bsky.richtext.facet#tag") {
                            feature["tag"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        } else {
                            null
                        }
                    }

                when {
                    linkUri != null -> {
                        addLink(
                            url =
                                LinkAnnotation.Url(
                                    url = linkUri,
                                    styles = TextLinkStyles(style = SpanStyle(color = accentColor)),
                                ),
                            start = startChar,
                            end = endChar,
                        )
                    }

                    mentionActor != null && onMentionClick != null -> {
                        addLink(
                            clickable =
                                LinkAnnotation.Clickable(
                                    tag = "mention:$mentionActor",
                                    styles = TextLinkStyles(style = SpanStyle(color = accentColor)),
                                    linkInteractionListener = { onMentionClick(mentionActor) },
                                ),
                            start = startChar,
                            end = endChar,
                        )
                    }

                    tagName != null && onTagClick != null -> {
                        addLink(
                            clickable =
                                LinkAnnotation.Clickable(
                                    tag = "tag:$tagName",
                                    styles = TextLinkStyles(style = SpanStyle(color = accentColor)),
                                    linkInteractionListener = { onTagClick(tagName) },
                                ),
                            start = startChar,
                            end = endChar,
                        )
                    }

                    else -> {
                        addStyle(
                            style = SpanStyle(color = accentColor),
                            start = startChar,
                            end = endChar,
                        )
                    }
                }
            }
        }
    }
}
